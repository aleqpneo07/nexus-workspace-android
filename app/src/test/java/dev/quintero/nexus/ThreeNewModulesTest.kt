package dev.quintero.nexus

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.feature.hub.HubDashboardRepository
import dev.quintero.nexus.feature.hub.OpenMeteoHelper
import dev.quintero.nexus.feature.snippets.CommandSnippetEntity
import dev.quintero.nexus.feature.snippets.SnippetCategory
import dev.quintero.nexus.feature.snippets.SnippetsDomainHelper
import dev.quintero.nexus.feature.snippets.SnippetsRepository
import dev.quintero.nexus.feature.webhooks.QuickAccessItemEntity
import dev.quintero.nexus.feature.webhooks.QuickAccessType
import dev.quintero.nexus.feature.webhooks.WebhooksDomainHelper
import dev.quintero.nexus.feature.webhooks.WebhooksRepository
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
class ThreeNewModulesTest {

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
    fun migration11To12_matchesCompiledRoomSchema() {
        val roomColsSnippets = readTableColumns(db.openHelper.writableDatabase, "command_snippets")
        val roomColsQuickAccess = readTableColumns(db.openHelper.writableDatabase, "quick_access_items")

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(11) {
                    override fun onCreate(sqDb: SupportSQLiteDatabase) {
                        sqDb.execSQL("CREATE TABLE IF NOT EXISTS night_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL)")
                        sqDb.execSQL("INSERT INTO night_tasks (title) VALUES ('Conservar datos v11')")
                    }

                    override fun onUpgrade(sqDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )

        helper.use {
            val rawDb = it.writableDatabase
            NexusDatabase.MIGRATION_11_12.migrate(rawDb)

            assertEquals(roomColsSnippets, readTableColumns(rawDb, "command_snippets"))
            assertEquals(roomColsQuickAccess, readTableColumns(rawDb, "quick_access_items"))

            rawDb.query("SELECT title FROM night_tasks").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Conservar datos v11", cursor.getString(0))
            }
        }
    }

    @Test
    fun snippets_seedFilterCopyCounterAndBackupRoundtrip() = runBlocking {
        val repo = SnippetsRepository(context, db.commandSnippetDao())
        repo.ensureSeededIfEmpty()

        val initial = db.commandSnippetDao().getAllSnapshot()
        assertTrue(initial.size >= 8)

        val gitMatches = SnippetsDomainHelper.filterAndSort(
            items = initial,
            categoryFilter = SnippetCategory.GIT,
            onlyFavorites = false,
            query = "reset"
        )
        assertEquals(1, gitMatches.size)
        assertEquals("git reset --soft HEAD~1", gitMatches.first().commandText)

        val favMatches = SnippetsDomainHelper.filterAndSort(
            items = initial,
            categoryFilter = null,
            onlyFavorites = true,
            query = ""
        )
        assertTrue(favMatches.isNotEmpty())
        assertTrue(favMatches.all { it.isFavorite })

        val targetId = gitMatches.first().id
        val prevUsage = gitMatches.first().usageCount
        repo.incrementUsage(targetId)
        val afterCopy = db.commandSnippetDao().getAllSnapshot().first { it.id == targetId }
        assertEquals(prevUsage + 1, afterCopy.usageCount)

        val custom = CommandSnippetEntity(
            id = "snip-test-custom",
            title = "Inspección Room",
            commandText = "sqlite3 nexus.db '.schema'",
            description = "Ver esquema SQL",
            category = SnippetCategory.SQL.name,
            isFavorite = true,
            usageCount = 2,
            updatedAtMillis = 999_999L
        )
        repo.upsertSnippet(custom)

        val exportedJson = repo.exportBackupJson()
        assertTrue(exportedJson.contains("snip-test-custom"))

        db.commandSnippetDao().deleteById("snip-test-custom")
        assertNull(db.commandSnippetDao().getAllSnapshot().find { it.id == "snip-test-custom" })

        val importedCount = repo.importBackupJson(exportedJson).getOrThrow()
        assertTrue(importedCount >= 9)
        assertNotNull(db.commandSnippetDao().getAllSnapshot().find { it.id == "snip-test-custom" })
    }

    @Test
    fun webhooks_lanDetectionHostParsingSeedAndBackupRoundtrip() = runBlocking {
        assertTrue(WebhooksDomainHelper.isPrivateLanHost("192.168.1.40"))
        assertTrue(WebhooksDomainHelper.isPrivateLanHost("10.0.0.5"))
        assertTrue(WebhooksDomainHelper.isPrivateLanHost("172.16.0.1"))
        assertTrue(WebhooksDomainHelper.isPrivateLanHost("172.31.255.10"))
        assertTrue(WebhooksDomainHelper.isPrivateLanHost("127.0.0.1"))
        assertTrue(WebhooksDomainHelper.isPrivateLanHost("localhost"))
        assertTrue(WebhooksDomainHelper.isPrivateLanHost("nas.local"))

        assertFalse(WebhooksDomainHelper.isPrivateLanHost("8.8.8.8"))
        assertFalse(WebhooksDomainHelper.isPrivateLanHost("example.com"))
        assertFalse(WebhooksDomainHelper.isPrivateLanHost("172.32.0.1"))
        assertFalse(WebhooksDomainHelper.isPrivateLanHost("192.169.1.1"))

        assertEquals("192.168.1.40" to 8000, WebhooksDomainHelper.extractHostAndPort("192.168.1.40:8000", 0))
        assertEquals("192.168.1.40" to 22, WebhooksDomainHelper.extractHostAndPort("192.168.1.40", 22))
        assertEquals("api.github.com" to 443, WebhooksDomainHelper.extractHostAndPort("https://api.github.com/zen", 0))

        assertEquals("https://github.com", WebhooksDomainHelper.normalizeOpenUrl("github.com"))
        assertEquals("http://192.168.1.40:8000", WebhooksDomainHelper.normalizeOpenUrl("192.168.1.40:8000"))
        assertNull(WebhooksDomainHelper.normalizeOpenUrl("javascript:alert(1)"))
        assertNull(WebhooksDomainHelper.normalizeOpenUrl("file:///etc/passwd"))

        val headers = WebhooksDomainHelper.parseHeadersJson("""{"Authorization":"Bearer abc123","X-Env":"dev"}""")
        assertEquals("Bearer abc123", headers["Authorization"])
        assertEquals("dev", headers["X-Env"])

        val repo = WebhooksRepository(context, db.quickAccessDao())
        repo.ensureSeededIfEmpty()
        val seeded = repo.getAllSnapshot()
        assertTrue(seeded.any { it.type == QuickAccessType.HOST_CHECK.name })
        assertTrue(seeded.any { it.type == QuickAccessType.WEBHOOK.name })
        assertTrue(seeded.any { it.type == QuickAccessType.QUICK_LINK.name })

        val customHook = QuickAccessItemEntity(
            id = "qa-test-hook",
            title = "Deploy Check",
            type = QuickAccessType.WEBHOOK.name,
            targetUrlOrHost = "https://httpbin.org/status/200",
            httpMethod = "GET",
            requireConfirmation = false,
            category = "API",
            sortOrder = 99,
            updatedAtMillis = 123_456L
        )
        repo.upsertItem(customHook)

        val backupJson = repo.exportBackupJson()
        assertTrue(backupJson.contains("qa-test-hook"))
        repo.deleteItem("qa-test-hook")
        assertNull(repo.getAllSnapshot().find { it.id == "qa-test-hook" })

        val imported = repo.importBackupJson(backupJson).getOrThrow()
        assertTrue(imported >= seeded.size)
        assertNotNull(repo.getAllSnapshot().find { it.id == "qa-test-hook" })
    }

    @Test
    fun hubDashboard_openMeteoParsingAndDailyHabits() {
        assertEquals("Despejado", OpenMeteoHelper.wmoCodeToSpanish(0))
        assertEquals("Poco nuboso", OpenMeteoHelper.wmoCodeToSpanish(2))
        assertEquals("Nublado", OpenMeteoHelper.wmoCodeToSpanish(3))
        assertEquals("Niebla", OpenMeteoHelper.wmoCodeToSpanish(45))
        assertEquals("Llovizna", OpenMeteoHelper.wmoCodeToSpanish(53))
        assertEquals("Lluvia", OpenMeteoHelper.wmoCodeToSpanish(63))
        assertEquals("Nieve", OpenMeteoHelper.wmoCodeToSpanish(73))
        assertEquals("Chubascos", OpenMeteoHelper.wmoCodeToSpanish(81))
        assertEquals("Tormenta", OpenMeteoHelper.wmoCodeToSpanish(95))

        val sampleForecast = """
            {
              "latitude": 37.25,
              "longitude": -6.9375,
              "current": {
                "time": "2026-12-18T11:30",
                "temperature_2m": 19.4,
                "weather_code": 2
              },
              "daily": {
                "temperature_2m_max": [22.8],
                "temperature_2m_min": [11.2],
                "precipitation_probability_max": [15]
              }
            }
        """.trimIndent()
        val weather = OpenMeteoHelper.parseForecastJson(
            rawJson = sampleForecast,
            cityName = "Huelva",
            lat = 37.2614,
            lon = -6.9447,
            nowMillis = 5_000L
        )
        assertNotNull(weather)
        assertEquals("Huelva", weather!!.cityName)
        assertEquals(19.4, weather.temperatureC!!, 0.01)
        assertEquals(22.8, weather.tempMaxC!!, 0.01)
        assertEquals(11.2, weather.tempMinC!!, 0.01)
        assertEquals(15, weather.rainProbabilityPct)
        assertEquals("Poco nuboso", weather.conditionLabel)

        val geoJson = """
            {
              "results": [
                {
                  "name": "Sevilla",
                  "latitude": 37.38283,
                  "longitude": -5.97317
                }
              ]
            }
        """.trimIndent()
        val geoMatch = OpenMeteoHelper.parseGeocodingFirstMatch(geoJson)
        assertNotNull(geoMatch)
        assertEquals("Sevilla", geoMatch!!.first)
        assertEquals(37.38283, geoMatch.second, 0.0001)
        assertEquals(-5.97317, geoMatch.third, 0.0001)

        val repo = HubDashboardRepository(context)
        val initialHabits = repo.loadHabits()
        assertTrue(initialHabits.size >= 3)

        val firstId = initialHabits.first().id
        val dayOne = "2026-12-18"
        val dayTwo = "2026-12-19"
        val afterToggle = repo.toggleHabit(firstId, dayOne)
        assertTrue(afterToggle.first { it.id == firstId }.isCompletedOn(dayOne))
        // New day should automatically reset completion check
        assertFalse(afterToggle.first { it.id == firstId }.isCompletedOn(dayTwo))

        val added = repo.addHabit("Estiramientos 10m")
        val addedItem = added.find { it.title == "Estiramientos 10m" }
        assertNotNull(addedItem)

        val afterDelete = repo.deleteHabit(addedItem!!.id)
        assertNull(afterDelete.find { it.id == addedItem.id })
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

package dev.quintero.nexus

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import dev.quintero.nexus.core.crypto.DeviceKeystoreCrypto
import dev.quintero.nexus.core.crypto.NexusAppSecurityManager
import dev.quintero.nexus.core.database.NexusDatabase
import dev.quintero.nexus.feature.finance.FinanceCategory
import dev.quintero.nexus.feature.finance.FinanceDomainHelper
import dev.quintero.nexus.feature.finance.FinanceExpenseDto
import dev.quintero.nexus.feature.finance.FinanceExpenseEntity
import dev.quintero.nexus.feature.finance.FinanceProfileDto
import dev.quintero.nexus.feature.finance.FinanceProfileEntity
import dev.quintero.nexus.feature.finance.FinanceRepository
import dev.quintero.nexus.feature.finance.FinanceSubscriptionDto
import dev.quintero.nexus.feature.finance.FinanceSubscriptionEntity
import dev.quintero.nexus.feature.finance.SubscriptionBillingCycle
import dev.quintero.nexus.feature.vault.VaultCategory
import dev.quintero.nexus.feature.vault.VaultDomainHelper
import dev.quintero.nexus.feature.vault.VaultEntryEntity
import dev.quintero.nexus.feature.vault.VaultEntrySeedDto
import dev.quintero.nexus.feature.vault.VaultRepository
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
class VaultAndFinanceTest {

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
    fun vaultDomainHelper_masksSecretsDetectsUrlsAndFiltersEntries() {
        val masked = VaultDomainHelper.maskPayload("nx_live_demo_98a7f6c5b4")
        assertTrue(masked.startsWith("nx_"))
        assertTrue(masked.endsWith("b4"))
        assertTrue(masked.contains("••••"))

        assertTrue(VaultDomainHelper.isLikelyWebUrl("https://developer.android.com"))
        assertFalse(VaultDomainHelper.isLikelyWebUrl("ssh user@192.168.1.10"))

        val entries = listOf(
            VaultEntryEntity(
                id = "v1",
                title = "Estado IPC",
                category = VaultCategory.COMMAND.name,
                subjectTag = "SO",
                payload = "ipcs -a",
                isPinned = true,
                updatedAtMillis = 100L
            ),
            VaultEntryEntity(
                id = "v2",
                title = "Túnel SSH",
                category = VaultCategory.SSH_LAB.name,
                subjectTag = "LAB",
                payload = "ssh user@host",
                isPinned = false,
                updatedAtMillis = 200L
            )
        )

        val onlySo = VaultDomainHelper.filterEntries(
            entries = entries,
            categoryFilter = null,
            subjectFilter = "SO",
            onlyPinned = false,
            searchQuery = ""
        )
        assertEquals(1, onlySo.size)
        assertEquals("v1", onlySo.first().id)

        val onlyPinned = VaultDomainHelper.filterEntries(
            entries = entries,
            categoryFilter = null,
            subjectFilter = null,
            onlyPinned = true,
            searchQuery = ""
        )
        assertEquals(1, onlyPinned.size)
        assertEquals("v1", onlyPinned.first().id)
    }

    @Test
    fun vaultRepository_seedsDemoAssetAndRoundtripsBackupJson() = runBlocking {
        val repo = VaultRepository(context, db.vaultDao())
        val count = repo.seedFromAssetForTest("demo_vault.json")
        assertEquals(5, count)

        val custom = VaultEntryEntity(
            id = "vault-custom-1",
            title = "Depuración Semáforos POSIX",
            category = VaultCategory.COMMAND.name,
            subjectTag = "SO",
            payload = "strace -f -e trace=ipc ./practica",
            secondaryValue = "Linux trace",
            isSecret = false,
            isPinned = true,
            updatedAtMillis = 9000L
        )
        repo.upsertEntry(custom)
        assertEquals(6, repo.getAllOnce().size)

        val exported = repo.exportBackupJson(repo.getAllOnce())
        db.vaultDao().deleteAll()
        assertTrue(repo.getAllOnce().isEmpty())

        val importResult = repo.importBackupJson(exported)
        assertTrue(importResult.isSuccess)
        assertEquals(6, importResult.getOrNull())
        assertNotNull(repo.getAllOnce().firstOrNull { it.id == "vault-custom-1" })
    }

    @Test
    fun financeDomainHelper_computesMonthlyTotalsRenewalsAndCategoryBreakdown() {
        val subs = listOf(
            FinanceSubscriptionEntity(
                id = "s1",
                name = "Gimnasio",
                amountEuros = 30.0,
                billingCycle = SubscriptionBillingCycle.MENSUAL.name,
                billingDayOfMonth = 1,
                category = FinanceCategory.DEPORTE.name,
                isActive = true
            ),
            FinanceSubscriptionEntity(
                id = "s2",
                name = "Dominio Anual",
                amountEuros = 24.0,
                billingCycle = SubscriptionBillingCycle.ANUAL.name,
                billingDayOfMonth = 28,
                category = FinanceCategory.SUSCRIPCIONES.name,
                isActive = true
            ),
            FinanceSubscriptionEntity(
                id = "s3",
                name = "Pausada",
                amountEuros = 15.0,
                billingCycle = SubscriptionBillingCycle.MENSUAL.name,
                billingDayOfMonth = 10,
                category = FinanceCategory.OCIO.name,
                isActive = false
            )
        )
        // 30 + (24 / 12) = 32.0
        assertEquals(32.0, FinanceDomainHelper.computeFixedMonthlyTotal(subs), 0.01)
        assertEquals(4, FinanceDomainHelper.daysUntilNextRenewal("2026-11-24", 28))

        val expenses = listOf(
            FinanceExpenseEntity(
                id = "e1",
                title = "Compra súper",
                amountEuros = 68.0,
                category = FinanceCategory.SUPERMERCADO.name,
                dateIso = "2026-11-20"
            )
        )
        val breakdown = FinanceDomainHelper.computeCategoryBreakdown(expenses, subs)
        assertEquals(3, breakdown.size)
        assertEquals(FinanceCategory.SUPERMERCADO, breakdown.first().category)
        assertEquals(68, breakdown.first().sharePercent)
    }

    @Test
    fun financeRepository_seedsDemoAssetAndRoundtripsBackupJson() = runBlocking {
        val repo = FinanceRepository(context, db.financeDao())
        val count = repo.seedFromAssetForTest("demo_finance.json", todayIso = "2026-11-24")
        assertEquals(6, count)

        val profile = repo.getProfileOrDefault()
        assertEquals(450.0, profile.monthlyBudgetEuros, 0.01)

        val exported = repo.exportBackupJson(
            profile = profile,
            expenses = repo.getAllExpensesOnce(),
            subscriptions = repo.getAllSubscriptionsOnce()
        )
        db.financeDao().deleteAllExpenses()
        db.financeDao().deleteAllSubscriptions()
        assertTrue(repo.getAllExpensesOnce().isEmpty())

        val imported = repo.importBackupJson(exported)
        assertTrue(imported.isSuccess)
        assertEquals(6, imported.getOrNull())
        assertEquals(3, repo.getAllExpensesOnce().size)
        assertEquals(3, repo.getAllSubscriptionsOnce().size)
    }

    @Test
    fun migration6To7_matchesCompiledRoomSchemaAndPreservesExistingTables() {
        val roomColsVault = readTableColumns(db.openHelper.writableDatabase, "vault_entries")
        val roomColsFinProfile = readTableColumns(db.openHelper.writableDatabase, "finance_profile")
        val roomColsFinExpenses = readTableColumns(db.openHelper.writableDatabase, "finance_expenses")
        val roomColsFinSubs = readTableColumns(db.openHelper.writableDatabase, "finance_subscriptions")

        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context)
                .name(null)
                .callback(object : SupportSQLiteOpenHelper.Callback(6) {
                    override fun onCreate(sqDb: SupportSQLiteDatabase) {
                        sqDb.execSQL("CREATE TABLE IF NOT EXISTS night_tasks (id INTEGER PRIMARY KEY AUTOINCREMENT, title TEXT NOT NULL)")
                        sqDb.execSQL("INSERT INTO night_tasks (title) VALUES ('Conservar datos v6')")
                    }

                    override fun onUpgrade(sqDb: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                })
                .build()
        )
        helper.use {
            val rawDb = it.writableDatabase
            NexusDatabase.MIGRATION_6_7.migrate(rawDb)

            assertEquals(roomColsVault, readTableColumns(rawDb, "vault_entries"))
            assertEquals(roomColsFinProfile, readTableColumns(rawDb, "finance_profile"))
            assertEquals(roomColsFinExpenses, readTableColumns(rawDb, "finance_expenses"))
            assertEquals(roomColsFinSubs, readTableColumns(rawDb, "finance_subscriptions"))

            rawDb.query("SELECT title FROM night_tasks").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals("Conservar datos v6", cursor.getString(0))
            }
        }
    }

    @Test
    fun syncEngine_mergesVaultAndFinanceWithLwwAndTombstones() {
        val vaultTopic = MisCosasSyncEngine.deriveVaultTopic("user@uni.es", "dGVzdA==")
        val finTopic = MisCosasSyncEngine.deriveFinanceTopic("user@uni.es", "dGVzdA==")
        assertTrue(vaultTopic.startsWith("nexus_vault_"))
        assertTrue(finTopic.startsWith("nexus_finance_"))

        val vaultMerge = MisCosasSyncEngine.mergeVault(
            localEntries = listOf(
                VaultEntryEntity(id = "v1", title = "Old", payload = "ls", updatedAtMillis = 100L),
                VaultEntryEntity(id = "v-del", title = "Del", payload = "rm", updatedAtMillis = 120L)
            ),
            localTombstones = emptyMap(),
            remoteEntries = listOf(
                VaultEntrySeedDto(id = "v1", title = "New", payload = "ls -la", updatedAtMillis = 300L)
            ),
            remoteTombstones = mapOf("v-del" to 500L)
        )
        assertTrue(vaultMerge.changedLocal)
        assertEquals(1, vaultMerge.mergedEntries.size)
        assertEquals("ls -la", vaultMerge.mergedEntries.first().payload)

        val finMerge = MisCosasSyncEngine.mergeFinance(
            localProfile = FinanceProfileEntity(monthlyBudgetEuros = 400.0, updatedAtMillis = 100L),
            localExpenses = listOf(
                FinanceExpenseEntity(id = "e1", title = "Local", amountEuros = 10.0, dateIso = "2026-11-24", updatedAtMillis = 100L),
                FinanceExpenseEntity(id = "e-del", title = "Borrar", amountEuros = 5.0, dateIso = "2026-11-24", updatedAtMillis = 100L)
            ),
            localSubscriptions = listOf(
                FinanceSubscriptionEntity(id = "s1", name = "Gym", amountEuros = 30.0, updatedAtMillis = 100L)
            ),
            localTombstones = mapOf("e-del" to 600L),
            remoteProfile = FinanceProfileDto(monthlyBudgetEuros = 500.0, updatedAtMillis = 400L),
            remoteExpenses = listOf(
                FinanceExpenseDto(id = "e1", title = "Remoto", amountEuros = 14.5, dateIso = "2026-11-24", updatedAtMillis = 350L)
            ),
            remoteSubscriptions = listOf(
                FinanceSubscriptionDto(id = "s1", name = "Gym Pro", amountEuros = 34.9, updatedAtMillis = 450L)
            ),
            remoteTombstones = emptyMap()
        )
        assertTrue(finMerge.changedLocal)
        assertEquals(500.0, finMerge.mergedProfile.monthlyBudgetEuros, 0.01)
        assertEquals(1, finMerge.mergedExpenses.size)
        assertNull(finMerge.mergedExpenses.find { it.id == "e-del" })
        assertEquals(14.5, finMerge.mergedExpenses.first().amountEuros, 0.01)
        assertEquals("Gym Pro", finMerge.mergedSubscriptions.first().name)
    }

    @Test
    fun deviceKeystoreCrypto_andVaultPinLock_hashVerifyAndMigrateSecrets() {
        val rawPrefs = context.getSharedPreferences("test_sec_prefs", Context.MODE_PRIVATE)
        rawPrefs.edit().putString("api_key", "AIzaSyTestSecretKey123").commit()

        val migratedRead = DeviceKeystoreCrypto.readAndMigrateSecret(rawPrefs, "api_key")
        assertEquals("AIzaSyTestSecretKey123", migratedRead)
        val storedAfterMigration = rawPrefs.getString("api_key", "").orEmpty()
        assertTrue(DeviceKeystoreCrypto.isEncrypted(storedAfterMigration))
        assertFalse(storedAfterMigration.contains("AIzaSy"))
        assertEquals("AIzaSyTestSecretKey123", DeviceKeystoreCrypto.decryptSecret(storedAfterMigration))

        val repo = VaultRepository(context, db.vaultDao())
        assertFalse(repo.getSecurityConfig().lockEnabled)

        repo.configureCustomPin("2580")
        val cfg = repo.getSecurityConfig()
        assertTrue(cfg.lockEnabled)
        assertTrue(cfg.hasCustomPin)
        assertTrue(repo.verifyCustomPin("2580"))
        assertFalse(repo.verifyCustomPin("0000"))

        repo.disableLock()
        assertFalse(repo.getSecurityConfig().lockEnabled)
        assertFalse(repo.verifyCustomPin("2580"))

        val appSec = NexusAppSecurityManager.getInstance(context)
        appSec.disablePinLock()
        assertFalse(appSec.currentConfig.isPinEnabled)

        appSec.configureSixDigitPin("190426")
        assertTrue(appSec.currentConfig.isPinEnabled)
        assertTrue(appSec.verifySixDigitPin("190426"))
        assertFalse(appSec.verifySixDigitPin("000000"))

        appSec.setRelockTimeoutSeconds(30)
        assertFalse(appSec.shouldRelockOnForeground(10_000L, 25_000L))
        assertTrue(appSec.shouldRelockOnForeground(10_000L, 45_000L))

        appSec.disablePinLock()
        assertFalse(appSec.currentConfig.isPinEnabled)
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

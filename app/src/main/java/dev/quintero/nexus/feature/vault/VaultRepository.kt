package dev.quintero.nexus.feature.vault

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class VaultRepository(
    private val context: Context,
    private val dao: VaultDao
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("nexus_vault_prefs", Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(VaultSeedPayloadDto::class.java).indent("  ")

    val entriesFlow: Flow<List<VaultEntryEntity>> = dao.observeAll()

    suspend fun ensureSeededIfEmpty() {
        if (prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)) return
        if (dao.count() > 0) {
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
            return
        }

        val personalJson = readAssetOrNull(PERSONAL_SEED_ASSET)
        if (personalJson != null) {
            seedFromRawJson(personalJson)
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
            return
        }

        val demoJson = readAssetOrNull(DEMO_SEED_ASSET)
        if (demoJson != null) {
            seedFromRawJson(demoJson)
        }
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
    }

    suspend fun seedFromAssetForTest(assetName: String): Int {
        val raw = readAssetOrNull(assetName) ?: return 0
        return seedFromRawJson(raw)
    }

    private suspend fun seedFromRawJson(rawJson: String): Int {
        val parsed = runCatching { payloadAdapter.fromJson(rawJson.trim()) }.getOrNull() ?: return 0
        if (parsed.entries.isEmpty()) return 0
        val entities = parsed.entries.mapIndexed { idx, dto ->
            dto.toEntity().copy(
                updatedAtMillis = if (dto.updatedAtMillis > 0L) dto.updatedAtMillis else (idx + 1).toLong()
            )
        }
        dao.upsertAll(entities)
        return entities.size
    }

    suspend fun getAllOnce(): List<VaultEntryEntity> = dao.getAllOnce()

    suspend fun upsertEntry(entry: VaultEntryEntity) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.upsert(entry)
    }

    suspend fun deleteEntry(id: String) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.deleteById(id)
    }

    suspend fun replaceAllFromSync(entries: List<VaultEntryEntity>) {
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        dao.replaceAll(entries)
    }

    fun exportBackupJson(entries: List<VaultEntryEntity>): String {
        val nowIso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }.format(Date())
        val payload = VaultSeedPayloadDto(
            version = 1,
            exportedAt = nowIso,
            entries = entries.map { it.toDto() }
        )
        return payloadAdapter.toJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val cleaned = rawJson.trim().removePrefix("\uFEFF").trim()
        val parsed = payloadAdapter.fromJson(cleaned)
            ?: error("El archivo JSON no corresponde a un backup de Bóveda E2EE.")
        val entities = parsed.entries
            .filter { it.id.isNotBlank() && it.title.isNotBlank() && it.payload.isNotBlank() }
            .map { it.toEntity() }
        dao.upsertAll(entities)
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        entities.size
    }

    private fun readAssetOrNull(assetName: String): String? = runCatching {
        context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { it.readText() }
    }.getOrNull()

    companion object {
        private const val KEY_INITIAL_SEED_DONE = "vault_initial_seed_v1"
        private const val PERSONAL_SEED_ASSET = "vault.json"
        private const val DEMO_SEED_ASSET = "demo_vault.json"
    }
}

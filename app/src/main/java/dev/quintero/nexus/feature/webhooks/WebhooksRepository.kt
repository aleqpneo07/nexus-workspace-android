package dev.quintero.nexus.feature.webhooks

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class WebhooksRepository(
    context: Context,
    private val dao: QuickAccessDao
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(WebhooksBackupPayloadDto::class.java).indent("  ")

    val itemsFlow: Flow<List<QuickAccessItemEntity>> = dao.observeAll()

    suspend fun ensureSeededIfEmpty() {
        if (prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)) return
        if (dao.count() > 0) {
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
            return
        }
        dao.upsertAll(WebhooksDomainHelper.starterItems())
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
    }

    suspend fun upsertItem(item: QuickAccessItemEntity) {
        dao.upsert(item)
    }

    suspend fun deleteItem(id: String) {
        dao.deleteById(id)
    }

    suspend fun getAllSnapshot(): List<QuickAccessItemEntity> = dao.getAllSnapshot()

    suspend fun exportBackupJson(): String {
        val current = dao.getAllSnapshot()
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val payload = WebhooksBackupPayloadDto(
            version = 1,
            exportedAt = isoFormat.format(Date()),
            items = current.map { it.toDto() }
        )
        return payloadAdapter.toJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val parsed = payloadAdapter.fromJson(rawJson.trim())
            ?: error("Formato JSON inválido para Accesos y Webhooks.")
        val valid = parsed.items
            .filter { it.title.isNotBlank() && it.targetUrlOrHost.isNotBlank() }
            .map { dto ->
                val cleanId = dto.id.ifBlank { "qa-${System.nanoTime()}" }
                dto.copy(id = cleanId).toEntity()
            }
        require(valid.isNotEmpty()) { "El archivo no contiene elementos válidos." }
        dao.upsertAll(valid)
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        valid.size
    }

    companion object {
        private const val PREFS_NAME = "nexus_webhooks_prefs"
        private const val KEY_INITIAL_SEED_DONE = "webhooks_seeded_v1"
    }
}

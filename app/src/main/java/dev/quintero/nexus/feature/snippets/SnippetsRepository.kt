package dev.quintero.nexus.feature.snippets

import android.content.Context
import android.content.SharedPreferences
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

class SnippetsRepository(
    context: Context,
    private val dao: CommandSnippetDao
) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val payloadAdapter = moshi.adapter(SnippetsBackupPayloadDto::class.java).indent("  ")

    val snippetsFlow: Flow<List<CommandSnippetEntity>> = dao.observeAll()

    suspend fun ensureSeededIfEmpty() {
        if (prefs.getBoolean(KEY_INITIAL_SEED_DONE, false)) return
        if (dao.count() > 0) {
            prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
            return
        }
        dao.upsertAll(SnippetsDomainHelper.starterSnippets())
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
    }

    suspend fun upsertSnippet(item: CommandSnippetEntity) {
        dao.upsert(item)
    }

    suspend fun incrementUsage(id: String) {
        dao.incrementUsage(id = id, nowMillis = System.currentTimeMillis())
    }

    suspend fun deleteSnippet(id: String) {
        dao.deleteById(id)
    }

    suspend fun exportBackupJson(): String {
        val current = dao.getAllSnapshot()
        val isoFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val payload = SnippetsBackupPayloadDto(
            version = 1,
            exportedAt = isoFormat.format(Date()),
            snippets = current.map { it.toDto() }
        )
        return payloadAdapter.toJson(payload)
    }

    suspend fun importBackupJson(rawJson: String): Result<Int> = runCatching {
        val parsed = payloadAdapter.fromJson(rawJson.trim())
            ?: error("Formato JSON inválido para Snippets.")
        val valid = parsed.snippets
            .filter { it.title.isNotBlank() && it.commandText.isNotBlank() }
            .map { dto ->
                val cleanId = dto.id.ifBlank { "snip-${System.nanoTime()}" }
                dto.copy(id = cleanId).toEntity()
            }
        require(valid.isNotEmpty()) { "El archivo no contiene snippets válidos." }
        dao.upsertAll(valid)
        prefs.edit().putBoolean(KEY_INITIAL_SEED_DONE, true).apply()
        valid.size
    }

    companion object {
        private const val PREFS_NAME = "nexus_snippets_prefs"
        private const val KEY_INITIAL_SEED_DONE = "snippets_seeded_v1"
    }
}
